// MobileGlues - gl/whrv.h
// Copyright (c) 2026 Wanders_Test3
// Licensed under the GNU Lesser General Public License v2.1:
//   https://www.gnu.org/licenses/old-licenses/lgpl-2.1.txt
// SPDX-License-Identifier: LGPL-2.1-only
// End of Source File Header

#ifndef MOBILEGLUES_WHRV_H
#define MOBILEGLUES_WHRV_H

#include "../includes.h"
#include "log.h"
#include <GL/gl.h>

void whrv_install_crash_handler();

void whrv_check_error(const char* where);

GLint whrv_tex_param(GLenum target, GLenum pname, GLint param);

void whrv_tex_storage(GLenum target, GLenum internal_format);

void whrv_tex_deleted(GLuint texture);

#endif
